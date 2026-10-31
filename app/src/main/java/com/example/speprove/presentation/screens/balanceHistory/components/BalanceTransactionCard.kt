package com.example.speprove.presentation.screens.balanceHistory.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.account.BalanceTransaction
import com.example.speprove.presentation.ui.theme.extendedColors
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun BalanceTransactionCard(transaction: BalanceTransaction) {
    val income = transaction.amount >= 0
    val accent = if (income) MaterialTheme.extendedColors.completedText else MaterialTheme.extendedColors.preparingText
    val category = stringResource(when (transaction.refType) {
        "payment" -> R.string.balance_history_payment
        "usage" -> R.string.balance_history_usage
        "refund" -> R.string.balance_history_refund
        "manual" -> R.string.balance_history_manual
        else -> R.string.balance_history_transaction
    })
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.size(38.dp).background(
                        if (income) MaterialTheme.extendedColors.completedBackground else MaterialTheme.extendedColors.preparingBackground,
                        RoundedCornerShape(12.dp)
                    ), contentAlignment = Alignment.Center
                ) {
                    Icon(
                        when {
                            transaction.refType == "refund" -> Icons.Default.Replay
                            income -> Icons.Default.NorthEast
                            else -> Icons.Default.SouthEast
                        }, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp)
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(category, style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatTransactionDate(transaction.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = (if (income) "+" else "") + formatCredits(transaction.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.65f)
                )
            }
            Text(transaction.label.ifBlank { category }, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    transaction.balanceBefore?.let {
                        stringResource(R.string.balance_history_change, formatCredits(it), formatCredits(transaction.balanceAfter))
                    } ?: stringResource(R.string.balance_history_after, formatCredits(transaction.balanceAfter)),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatCredits(value: Int): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

private fun formatTransactionDate(value: String): String {
    val date = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX").firstNotNullOfOrNull { pattern ->
        runCatching { SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(value) }.getOrNull()
    } ?: return value
    return SimpleDateFormat("HH:mm - dd/MM/yyyy", Locale.getDefault()).format(date)
}