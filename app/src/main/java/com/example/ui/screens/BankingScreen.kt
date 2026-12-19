package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.data.model.TransactionType
import com.example.ui.BankingTotals
import com.example.ui.components.EmptyCategoryCard
import com.example.ui.components.LtrMonoCodeText
import com.example.ui.components.SourcePill
import com.example.ui.theme.BankDepositContainer
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BankIndigo
import com.example.ui.theme.BankWithdrawalContainer
import com.example.ui.theme.BankWithdrawalRose
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters
import kotlin.math.abs

@Composable
fun BankingScreen(
    transactions: List<ClassifiedSmsEntity>,
    totals: BankingTotals,
    selectedBank: String?,
    onSelectBank: (String?) -> Unit,
    onOpenDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Fintech Ledger Hero Summary
        item(key = "banking_hero") {
            BankingSummaryHeroCard(totals = totals, txCount = transactions.size)
        }

        // Bank Filter Chips
        if (totals.banks.isNotEmpty()) {
            item(key = "bank_filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "bank_all") {
                        FilterChip(
                            selected = selectedBank == null,
                            onClick = { onSelectBank(null) },
                            label = { Text("All Banks") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianSurface,
                                selectedContainerColor = BankIndigo.copy(alpha = 0.2f),
                                labelColor = TextSecondary,
                                selectedLabelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedBank == null,
                                borderColor = ObsidianBorder,
                                selectedBorderColor = BankIndigo.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bank_filter_all")
                        )
                    }
                    items(totals.banks, key = { "bank_chip_$it" }) { bank ->
                        val isSelected = selectedBank == bank
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectBank(if (isSelected) null else bank) },
                            label = { Text(bank) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = ObsidianSurface,
                                selectedContainerColor = BankIndigo.copy(alpha = 0.2f),
                                labelColor = TextSecondary,
                                selectedLabelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = ObsidianBorder,
                                selectedBorderColor = BankIndigo.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (transactions.isEmpty()) {
            item(key = "empty_banking") {
                EmptyCategoryCard(
                    icon = Icons.Filled.AccountBalance,
                    accent = BankDepositEmerald,
                    title = "No bank alerts yet",
                    subtitle = "Deposits, withdrawals, and balance notifications from your banks will automatically organize here."
                )
            }
        } else {
            items(transactions, key = { "bank_tx_${it.id}" }) { tx ->
                BankTransactionLedgerCard(
                    sms = tx,
                    onClick = { onOpenDetail(tx.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun BankingSummaryHeroCard(
    totals: BankingTotals,
    txCount: Int
) {
    val net = totals.totalDeposits - totals.totalWithdrawals
    val netColor = if (net >= 0) BankDepositEmerald else BankWithdrawalRose
    val netSign = if (net >= 0) "+" else "-"

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("banking_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            BankIndigo.copy(alpha = 0.16f),
                            ObsidianSurface
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Net Banking Cash Flow",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$netSign ${PersianFormatters.formatAmountFa(abs(net))} ${totals.currencyLabel}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = netColor
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$txCount txns",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            HorizontalDivider(color = ObsidianBorderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LedgerStatPill(
                    title = "Total Deposits",
                    amount = "+ ${PersianFormatters.formatAmountFa(totals.totalDeposits)}",
                    unit = totals.currencyLabel,
                    accent = BankDepositEmerald,
                    container = BankDepositContainer,
                    modifier = Modifier.weight(1f)
                )
                LedgerStatPill(
                    title = "Total Withdrawals",
                    amount = "- ${PersianFormatters.formatAmountFa(totals.totalWithdrawals)}",
                    unit = totals.currencyLabel,
                    accent = BankWithdrawalRose,
                    container = BankWithdrawalContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LedgerStatPill(
    title: String,
    amount: String,
    unit: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = accent)
        Text(
            text = "$amount $unit",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BankTransactionLedgerCard(
    sms: ClassifiedSmsEntity,
    onClick: () -> Unit
) {
    val txType = sms.transactionTypeEnum
    val (accent, bg, icon, prefix) = when (txType) {
        TransactionType.DEPOSIT -> Quad(BankDepositEmerald, BankDepositContainer, Icons.Filled.ArrowDownward, "+")
        TransactionType.WITHDRAWAL -> Quad(BankWithdrawalRose, BankWithdrawalContainer, Icons.Filled.ArrowUpward, "-")
        TransactionType.INFO -> Quad(BankIndigo, ObsidianSurfaceElevated, Icons.Filled.Info, "")
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("bank_tx_card_${sms.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Direction icon badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = txType.labelFa,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sms.bankName ?: sms.senderName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (sms.amount != null && sms.amount > 0L) {
                        Text(
                            text = "$prefix ${PersianFormatters.formatAmountFa(sms.amount)} ${PersianFormatters.formatCurrencyLabel(sms.currencyLabel)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    } else {
                        Text(
                            text = txType.labelFa,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                }

                // Balance + Card Last 4 row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!sms.balanceText.isNullOrBlank()) {
                        Text(
                            text = "Bal: ${PersianFormatters.toPersianDigits(sms.balanceText)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = sms.aiSummary ?: sms.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (!sms.cardLast4.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianSurfaceElevated)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CreditCard,
                                contentDescription = "Card number",
                                tint = TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            LtrMonoCodeText(
                                code = "••${sms.cardLast4}",
                                color = TextSecondary,
                                fontSizeSp = 11,
                                letterSpacingSp = 0.5f
                            )
                        }
                    }
                }

                Text(
                    text = PersianFormatters.formatRelativeTimeFa(sms.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
