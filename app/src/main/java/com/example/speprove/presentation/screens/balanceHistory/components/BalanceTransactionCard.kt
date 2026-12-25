package com.example.speprove.presentation.screens.balanceHistory.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.credit.CreditLog
import com.example.speprove.domain.models.credit.CreditLogFilter
import com.example.speprove.presentation.common.components.cardBorder
import com.example.speprove.presentation.common.utils.toDisplayDateTime
import com.example.speprove.presentation.ui.theme.CardPadding
import com.example.speprove.presentation.ui.theme.extendedColors
import java.text.NumberFormat

@Composable
fun BalanceTransactionCard(transaction: CreditLog) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val extended = MaterialTheme.extendedColors
    val income = transaction.amount >= 0
    val accent = if (income) extended.completedText else extended.preparingText
    val iconBackground = if (income) extended.completedBackground else extended.preparingBackground
    val type = CreditLogFilter.entries.firstOrNull { it != CreditLogFilter.ALL && it.apiValue == transaction.refType }
    val category = stringResource(type?.labelRes() ?: R.string.balance_history_transaction)
    val format = remember { NumberFormat.getIntegerInstance() }
    val date = remember(transaction.createdAt) { transaction.createdAt.toDisplayDateTime() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceBright,
        border = cardBorder()
    ) {
        Column(Modifier.padding(CardPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(36.dp).background(iconBackground, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        when {
                            type == CreditLogFilter.REFUND -> Icons.Default.Replay
                            income -> Icons.Default.NorthEast
                            else -> Icons.Default.SouthEast
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = accent
                    )
                }
                Text(category, Modifier.weight(1f), style = typography.titleSmall)
                Text(
                    text = (if (income) "+" else "") + format.format(transaction.amount),
                    style = typography.titleMedium,
                    color = accent
                )
            }
            if (transaction.label.isNotBlank() && transaction.label != category) {
                Text(transaction.label, style = typography.bodySmall)
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    date,
                    modifier = Modifier.padding(end = 8.dp),
                    style = typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.balance_history_change,
                        format.format(transaction.balanceBefore),
                        format.format(transaction.balanceAfter)
                    ),
                    style = typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}
