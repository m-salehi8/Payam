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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.ui.OtpOrderSegment
import com.example.ui.components.EmptyCategoryCard
import com.example.ui.components.LtrMonoCodeText
import com.example.ui.components.QuickCopyButton
import com.example.ui.components.SegmentedDarkSwitcher
import com.example.ui.components.SourcePill
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.OrderViolet
import com.example.ui.theme.OrderVioletContainer
import com.example.ui.theme.OtpCyan
import com.example.ui.theme.OtpCyanContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters

@Composable
fun OtpAndOrdersScreen(
    otps: List<ClassifiedSmsEntity>,
    orders: List<ClassifiedSmsEntity>,
    selectedSegment: OtpOrderSegment,
    onSelectSegment: (OtpOrderSegment) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onCopiedFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "otp_order_switcher") {
            SegmentedDarkSwitcher(
                firstLabel = OtpOrderSegment.OTP.labelFa,
                firstCount = otps.size,
                secondLabel = OtpOrderSegment.ORDER.labelFa,
                secondCount = orders.size,
                isFirstSelected = selectedSegment == OtpOrderSegment.OTP,
                firstAccent = OtpCyan,
                secondAccent = OrderViolet,
                onSelectFirst = { onSelectSegment(OtpOrderSegment.OTP) },
                onSelectSecond = { onSelectSegment(OtpOrderSegment.ORDER) }
            )
        }

        if (selectedSegment == OtpOrderSegment.OTP) {
            if (otps.isEmpty()) {
                item(key = "empty_otps") {
                    EmptyCategoryCard(
                        icon = Icons.Filled.Password,
                        accent = OtpCyan,
                        title = "No OTP codes yet",
                        subtitle = "Verification codes and one-time banking passwords appear here automatically with a large copy button."
                    )
                }
            } else {
                items(otps, key = { "otp_${it.id}" }) { otp ->
                    OtpVaultCard(
                        sms = otp,
                        onOpenDetail = { onOpenDetail(otp.id) },
                        onCopiedFeedback = onCopiedFeedback
                    )
                }
            }
        } else {
            if (orders.isEmpty()) {
                item(key = "empty_orders") {
                    EmptyCategoryCard(
                        icon = Icons.Filled.LocalShipping,
                        accent = OrderViolet,
                        title = "No orders or packages yet",
                        subtitle = "Delivery updates from Digikala, SnappBox, Post, and Tipax appear here with tracking and handoff codes."
                    )
                }
            } else {
                items(orders, key = { "order_${it.id}" }) { order ->
                    OrderTrackerCard(
                        sms = order,
                        onOpenDetail = { onOpenDetail(order.id) },
                        onCopiedFeedback = onCopiedFeedback
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun OtpVaultCard(
    sms: ClassifiedSmsEntity,
    onOpenDetail: () -> Unit,
    onCopiedFeedback: (String) -> Unit
) {
    val isFresh = PersianFormatters.isOtpFresh(sms.timestamp)
    val accent = if (isFresh) OtpCyan else TextMuted

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, if (isFresh) OtpCyan.copy(alpha = 0.45f) else ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isFresh) 1f else 0.78f)
            .clickable(onClick = onOpenDetail)
            .testTag("otp_card_${sms.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isFresh) OtpCyanContainer else ObsidianSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "OTP code",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = sms.serviceName ?: sms.senderName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = PersianFormatters.formatRelativeTimeFa(sms.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isFresh) OtpCyan.copy(alpha = 0.16f) else ObsidianSurfaceElevated)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isFresh) "Fresh" else "Expired",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }

            if (!sms.otpCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianSurfaceElevated)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LtrMonoCodeText(
                        code = PersianFormatters.formatOtpSpaced(sms.otpCode),
                        color = if (isFresh) TextPrimary else TextSecondary,
                        fontSizeSp = 26,
                        letterSpacingSp = 3f,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    QuickCopyButton(
                        textToCopy = sms.otpCode,
                        copyLabel = "OTP Code",
                        accentColor = OtpCyan,
                        onCopiedFeedback = onCopiedFeedback,
                        buttonText = "Copy",
                        testTagName = "copy_otp_${sms.id}"
                    )
                }
            } else {
                Text(
                    text = sms.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OrderTrackerCard(
    sms: ClassifiedSmsEntity,
    onOpenDetail: () -> Unit,
    onCopiedFeedback: (String) -> Unit
) {
    val rawStatus = sms.orderStatus.orEmpty()
    val stepIndex = when {
        rawStatus.contains("تحویل شده") -> 3
        rawStatus.contains("آماده") || rawStatus.contains("پیک") -> 2
        rawStatus.contains("مسیر") || rawStatus.contains("ارسال") -> 1
        else -> 1
    }
    val statusLabel = when (stepIndex) {
        3 -> "Delivered"
        2 -> "Out for delivery"
        else -> "In transit"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, OrderViolet.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("order_card_${sms.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(OrderVioletContainer)
                            .border(1.dp, OrderViolet.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = "Order",
                            tint = OrderViolet,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = sms.courierName ?: sms.senderName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = PersianFormatters.formatRelativeTimeFa(sms.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (stepIndex == 3) BankDepositEmerald.copy(alpha = 0.16f)
                            else OrderViolet.copy(alpha = 0.18f)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (stepIndex == 3) BankDepositEmerald else OrderViolet
                    )
                }
            }

            // 3-step sleek delivery progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Dispatched", "With Courier", "Delivered").forEachIndexed { idx, stepLabel ->
                    val active = idx < stepIndex
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) OrderViolet else ObsidianSurfaceElevated
                                )
                        )
                        Text(
                            text = stepLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) TextPrimary else TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!sms.trackingCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurfaceElevated)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Delivery / Tracking Code",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        LtrMonoCodeText(
                            code = sms.trackingCode,
                            color = OrderViolet,
                            fontSizeSp = 17,
                            letterSpacingSp = 1.5f
                        )
                    }
                    QuickCopyButton(
                        textToCopy = sms.trackingCode,
                        copyLabel = "Tracking Code",
                        accentColor = OrderViolet,
                        onCopiedFeedback = onCopiedFeedback,
                        buttonText = "Copy",
                        testTagName = "copy_tracking_${sms.id}"
                    )
                }
            } else {
                Text(
                    text = sms.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
