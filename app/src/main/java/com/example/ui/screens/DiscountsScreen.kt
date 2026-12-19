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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.ui.components.EmptyCategoryCard
import com.example.ui.components.LtrMonoCodeText
import com.example.ui.components.QuickCopyButton
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.pressScale
import com.example.ui.theme.BankDepositEmerald
import com.example.ui.theme.DiscountAmber
import com.example.ui.theme.DiscountAmberContainer
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.PayamYarTokens
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters

@Composable
fun DiscountsScreen(
    discounts: List<ClassifiedSmsEntity>,
    showUsedCoupons: Boolean,
    onToggleShowUsed: () -> Unit,
    onToggleUsed: (Long, Boolean) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onCopiedFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val display = LocalDisplaySettings.current
    val activeList = discounts.filter { !it.isCouponUsed }
    val usedList = discounts.filter { it.isCouponUsed }
    val displayed = if (showUsedCoupons) discounts else activeList

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "coupon_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (display.isRtl) "کیف تخفیف‌ها" else "Coupon Wallet",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${PersianFormatters.formatIntFa(activeList.size, display.usePersianDigits)} active • ${PersianFormatters.formatIntFa(usedList.size, display.usePersianDigits)} used",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                FilterChip(
                    selected = showUsedCoupons,
                    onClick = onToggleShowUsed,
                    label = { Text(if (display.isRtl) "مصرف‌شده‌ها" else "Show used") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = PayamYarTokens.Colors.SurfaceCard,
                        selectedContainerColor = DiscountAmberContainer,
                        labelColor = TextSecondary,
                        selectedLabelColor = DiscountAmber
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = showUsedCoupons,
                        borderColor = PayamYarTokens.Colors.HairlineBorder,
                        selectedBorderColor = DiscountAmber.copy(alpha = 0.50f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_used_coupons_chip")
                )
            }
        }

        if (displayed.isEmpty()) {
            item(key = "empty_coupons") {
                EmptyCategoryCard(
                    icon = Icons.Rounded.LocalOffer,
                    accent = DiscountAmber,
                    title = if (display.isRtl) "کد تخفیف فعالی نیست" else "No active discount codes",
                    subtitle = "Promo codes from SnappFood, Digikala, Tapsi, and stores are automatically extracted here for 1-tap copy."
                )
            }
        } else {
            itemsIndexed(displayed, key = { _, it -> "discount_${it.id}" }) { index, coupon ->
                StaggeredEntrance(index = index) {
                    CouponTicketCard(
                        sms = coupon,
                        onToggleUsed = { onToggleUsed(coupon.id, !coupon.isCouponUsed) },
                        onOpenDetail = { onOpenDetail(coupon.id) },
                        onCopiedFeedback = onCopiedFeedback
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun CouponTicketCard(
    sms: ClassifiedSmsEntity,
    onToggleUsed: () -> Unit,
    onOpenDetail: () -> Unit,
    onCopiedFeedback: (String) -> Unit
) {
    val display = LocalDisplaySettings.current
    val isUsed = sms.isCouponUsed
    val borderColor = if (isUsed) PayamYarTokens.Colors.HairlineBorder else DiscountAmber.copy(alpha = 0.35f)
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(PayamYarTokens.Radii.CardLarge),
        color = PayamYarTokens.Colors.SurfaceCard,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isUsed) 0.62f else 1f)
            .pressScale(interactionSource, pressedScale = 0.985f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onOpenDetail)
            .testTag("coupon_card_${sms.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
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
                            .background(DiscountAmberContainer)
                            .border(1.dp, DiscountAmber.copy(alpha = 0.32f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = "Discount",
                            tint = DiscountAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = sms.brandName ?: sms.senderName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                if (!sms.discountValue.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(DiscountAmber.copy(alpha = 0.16f))
                            .border(1.dp, DiscountAmber.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = PersianFormatters.formatDigits(sms.discountValue, display.usePersianDigits),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = DiscountAmber
                        )
                    }
                }
            }

            // Perforated Ticket Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .drawBehind {
                        val y = size.height / 2f
                        drawLine(
                            color = PayamYarTokens.Colors.HairlineBorder,
                            start = Offset(24f, y),
                            end = Offset(size.width - 24f, y),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                        drawCircle(
                            color = PayamYarTokens.Colors.BgMid,
                            radius = 18f,
                            center = Offset(0f, y)
                        )
                        drawCircle(
                            color = PayamYarTokens.Colors.BgMid,
                            radius = 18f,
                            center = Offset(size.width, y)
                        )
                    }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!sms.promoCode.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PayamYarTokens.Colors.SurfaceElevated)
                            .border(1.dp, PayamYarTokens.Colors.HairlineBorder, RoundedCornerShape(14.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (display.isRtl) "کد تخفیف" else "Promo Code",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            LtrMonoCodeText(
                                code = sms.promoCode,
                                color = if (isUsed) TextMuted else DiscountAmber,
                                fontSizeSp = 19,
                                letterSpacingSp = 2f,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        QuickCopyButton(
                            textToCopy = sms.promoCode,
                            copyLabel = "Promo Code ${sms.brandName.orEmpty()}",
                            accentColor = DiscountAmber,
                            onCopiedFeedback = onCopiedFeedback,
                            buttonText = "Copy",
                            testTagName = "copy_coupon_${sms.id}"
                        )
                    }
                } else {
                    Text(
                        text = sms.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (isUsed) TextDecoration.LineThrough else TextDecoration.None
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!sms.expiryText.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Expiry",
                                tint = TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = PersianFormatters.formatDigits(sms.expiryText, display.usePersianDigits),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (!sms.aiSummary.isNullOrBlank()) {
                            Text(
                                text = sms.aiSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val usedInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onToggleUsed,
                        interactionSource = usedInteraction,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isUsed) BankDepositEmerald.copy(alpha = 0.14f) else PayamYarTokens.Colors.SurfaceElevated,
                        border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(usedInteraction)
                            .testTag("mark_coupon_used_${sms.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isUsed) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = if (isUsed) "Used" else "Mark as used",
                                tint = if (isUsed) BankDepositEmerald else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isUsed) "Used" else "Mark used",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isUsed) BankDepositEmerald else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
