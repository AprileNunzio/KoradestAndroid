package com.nunziotech.koradest.feature.famiglia

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.help.HelpHeader
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.module.family.MoneyFlow
import com.nunziotech.koradest.module.family.PaymentLogic
import com.nunziotech.koradest.module.family.PaymentStatus
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun MovementsSection(state: FamigliaUiState, month: YearMonth, onOpen: (String) -> Unit) {
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val largeFont = isLargeFontScale()
    HelpHeader(
        stringResource(R.string.famiglia_movements),
        help(R.string.famiglia_movements, R.string.famiglia_movements_help_body, R.string.famiglia_movements_help_why),
    )
    val movements = state.ledger.transactions
        .filter { transaction ->
            YearMonth.from(transaction.date) == month ||
                PaymentLogic.breakdown(transaction, state.ledger).any { YearMonth.from(it.date) == month }
        }
        .sortedByDescending { it.date }
    movements.forEach { transaction ->
        val flow = transaction.category.flow
        val movementType = if (flow == MoneyFlow.INCOME) MovementType.INCOME else MovementType.EXPENSE
        val remaining = PaymentLogic.remainingCents(transaction)
        val overdue = PaymentLogic.isOverdue(transaction, state.today)
        Row(
            Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget).clickable { onOpen(transaction.id) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Column(Modifier.weight(1f)) {
                Text(transaction.description, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.famiglia_movement_line, stringResource(categoryLabel(transaction.category)), transaction.date.format(dateFormatter)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    buildString {
                        append(stringResource(statusLabel(transaction.status, flow)))
                        if (remaining > 0L && transaction.status != PaymentStatus.TO_PAY) {
                            append(", ")
                            append(stringResource(R.string.famiglia_remaining, MoneyFormatter.format(remaining)))
                        }
                        if (transaction.estimated && remaining > 0L) {
                            append(", ")
                            append(stringResource(R.string.famiglia_estimated))
                        }
                        if (overdue) {
                            append(", ")
                            append(stringResource(R.string.famiglia_overdue))
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
                if (largeFont) AmountText(cents = transaction.amountCents, type = movementType)
            }
            if (!largeFont) AmountText(cents = transaction.amountCents, type = movementType)
        }
    }
}

@Composable
internal fun TransactionHost(
    state: FamigliaUiState,
    selectedId: String?,
    onClose: () -> Unit,
    onEvent: (FamigliaEvent) -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    val transaction = state.ledger.transactions.firstOrNull { it.id == selectedId } ?: return
    if (editing) {
        TransactionDialog(state.ledger, state.month, transaction, { editing = false }) {
            onEvent(FamigliaEvent.AddTransaction(it))
            editing = false
        }
    } else {
        PaymentsDialog(transaction, state.ledger, state.today, onEvent, { editing = true }, onClose)
    }
}
