package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.ui.components.GroupedListRowContainer
import com.example.ui.components.LtrMonoCodeText
import com.example.ui.components.SectionLabelHeader
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.pressScale
import com.example.ui.theme.BankDepositContainer
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.BankWithdrawalContainer
import com.example.ui.theme.BankWithdrawalRose
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.PayamYarTokens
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
    val display = LocalDisplaySettings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp)
    ) {
        item(key = "banking_hero", contentType = "hero") {
            BankingSummaryHeroCard(
                totals = totals,
                txCount = transactions.size,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        if (totals.banks.isNotEmpty()) {
            item(key = "bank_filters", contentType = "filter_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    item(key = "bank_all") {
                        FilterChip(
                            selected = selectedBank == null,
                            onClick = { onSelectBank(null) },
                            label = { Text(if (display.isRtl) "همه بانک‌ها" else "All Banks") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PayamYarTokens.Colors.SurfaceCard,
                                selectedContainerColor = PayamYarTokens.Colors.AccentBlueSoft,
                                labelColor = TextSecondary,
                                selectedLabelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedBank == null,
                                borderColor = PayamYarTokens.Colors.HairlineBorder,
                                selectedBorderColor = PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.55f)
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
                                containerColor = PayamYarTokens.Colors.SurfaceCard,
                                selectedContainerColor = PayamYarTokens.Colors.AccentBlueSoft,
                                labelColor = TextSecondary,
                                selectedLabelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = PayamYarTokens.Colors.HairlineBorder,
                                selectedBorderColor = PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (transactions.isEmpty()) {
            item(key = "empty_banking", contentType = "empty") {
                EmptyCategoryCard(
                    icon = Icons.Rounded.AccountBalance,
                    accent = BankDepositEmerald,
                    title = if (display.isRtl) "تراکنش بانکی ثبت نشده" else "No bank alerts yet",
                    subtitle = if (display.isRtl) {
                        "واریزها، برداشت‌ها و موجودی حساب‌های بانکی شما به‌صورت خودکار اینجا دسته‌بندی می‌شوند."
                    } else {
                        "Deposits, withdrawals, and balance notifications from your banks will automatically organize here."
                    }
                )
            }
        } else {
            item(key = "banking_tx_header", contentType = "section_header") {
                SectionLabelHeader(
                    title = if (display.isRtl) "تراکنش‌ها" else "TRANSACTIONS",
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            itemsIndexed(
                items = transactions,
                key = { _, tx -> "bank_tx_${tx.id}" },
                contentType = { _, _ -> "bank_tx_row" }
            ) { idx, tx ->
                GroupedListRowContainer(
                    isFirst = idx == 0,
                    isLast = idx == transactions.lastIndex
                ) {
                    StaggeredEntrance(index = idx) {
                        BankTransactionLedgerRow(
                            sms = tx,
                            onClick = { onOpenDetail(tx.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BankingSummaryHeroCard(
    totals: BankingTotals,
    txCount: Int,
    modifier: Modifier = Modifier
) {
    val display = LocalDisplaySettings.current
    val net = totals.totalDeposits - totals.totalWithdrawals
    val netColor = if (net >= 0) BankDepositEmerald else BankWithdrawalRose
    val netSign = if (net >= 0) "+" else "-"

    Surface(
        shape = RoundedCornerShape(PayamYarTokens.Radii.CardLarge),
        color = PayamYarTokens.Colors.SurfaceCard,
        border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("banking_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            PayamYarTokens.Colors.AccentBlue.copy(alpha = 0.14f),
                            PayamYarTokens.Colors.SurfaceCard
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (display.isRtl) "خالص جریان نقدی" else "Net Banking Cash Flow",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = PersianFormatters.formatSignedAmount(
                            amount = abs(net),
                            sign = netSign,
                            currencyLabel = totals.currencyLabel,
                            isRtl = display.isRtl,
                            usePersianDigits = display.usePersianDigits
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = netColor
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(PayamYarTokens.Colors.SurfaceElevated)
                        .border(1.dp, PayamYarTokens.Colors.HairlineBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    val countStr = PersianFormatters.formatIntFa(txCount, display.usePersianDigits)
                    Text(
                        text = if (display.isRtl) "$countStr تراکنش" else "$countStr txns",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            HorizontalDivider(color = PayamYarTokens.Colors.HairlineDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LedgerStatPill(
                    title = if (display.isRtl) "مجموع واریز" else "Total Deposits",
                    formattedValue = PersianFormatters.formatSignedAmount(
                        amount = totals.totalDeposits,
                        sign = "+",
                        currencyLabel = totals.currencyLabel,
                        isRtl = display.isRtl,
                        usePersianDigits = display.usePersianDigits
                    ),
                    accent = BankDepositEmerald,
                    container = BankDepositContainer,
                    modifier = Modifier.weight(1f)
                )
                LedgerStatPill(
                    title = if (display.isRtl) "مجموع برداشت" else "Total Withdrawals",
                    formattedValue = PersianFormatters.formatSignedAmount(
                        amount = totals.totalWithdrawals,
                        sign = "-",
                        currencyLabel = totals.currencyLabel,
                        isRtl = display.isRtl,
                        usePersianDigits = display.usePersianDigits
                    ),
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
    formattedValue: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.labelSmall, color = accent)
        Text(
            text = formattedValue,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BankTransactionLedgerRow(
    sms: ClassifiedSmsEntity,
    onClick: () -> Unit
) {
    val display = LocalDisplaySettings.current
    val txType = sms.transactionTypeEnum
    val interactionSource = remember { MutableInteractionSource() }
    val (accent, bg, icon, prefix) = when (txType) {
        TransactionType.DEPOSIT -> Quad(BankDepositEmerald, BankDepositContainer, Icons.Rounded.ArrowDownward, "+")
        TransactionType.WITHDRAWAL -> Quad(BankWithdrawalRose, BankWithdrawalContainer, Icons.Rounded.ArrowUpward, "-")
        TransactionType.INFO -> Quad(PayamYarTokens.Colors.AccentBlueBright, PayamYarTokens.Colors.SurfaceElevated, Icons.Rounded.Info, "")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.985f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag("bank_tx_card_${sms.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = txType.labelFa,
                tint = accent,
                modifier = Modifier.size(20.dp)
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
                        text = PersianFormatters.formatSignedAmount(
                            amount = sms.amount,
                            sign = prefix,
                            currencyLabel = sms.currencyLabel,
                            isRtl = display.isRtl,
                            usePersianDigits = display.usePersianDigits
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                } else {
                    Text(
                        text = txType.displayLabel(display.isRtl),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!sms.balanceText.isNullOrBlank()) {
                    val balPrefix = if (display.isRtl) "مانده: " else "Bal: "
                    Text(
                        text = "$balPrefix${PersianFormatters.formatDigits(sms.balanceText, display.usePersianDigits)}",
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
                            .background(PayamYarTokens.Colors.SurfaceElevated)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreditCard,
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
                text = PersianFormatters.formatRowTime(
                    timestamp = sms.timestamp,
                    isRtl = display.isRtl,
                    useJalali = display.useJalaliCalendar,
                    usePersianDigits = display.usePersianDigits
                ),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
