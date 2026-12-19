package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.sms.SmsAddressUtils
import com.example.ui.components.EmptyCategoryCard
import com.example.ui.components.GroupedListRowContainer
import com.example.ui.components.HairlineCard
import com.example.ui.components.SectionLabelHeader
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.pressScale
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.PayamYarTokens
import com.example.ui.theme.SpamSlate
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.util.PersianFormatters

@Composable
fun SpamScreen(
    spams: List<ClassifiedSmsEntity>,
    onOpenDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val display = LocalDisplaySettings.current
    val isRtl = display.isRtl

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp)
    ) {
        item(key = "spam_summary", contentType = "summary") {
            HairlineCard(modifier = Modifier.padding(bottom = 16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PayamYarTokens.Colors.SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = if (isRtl) "فیلتر هرزنامه" else "Spam filter",
                            tint = SpamSlate,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val countStr = PersianFormatters.formatIntFa(spams.size, display.usePersianDigits)
                        Text(
                            text = if (isRtl) {
                                "$countStr پیام تبلیغاتی فیلتر شد"
                            } else {
                                "$countStr promotional messages filtered"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isRtl) {
                                "بدون مزاحمت و اعلان از صندوق اصلی جدا شده‌اند. برای انتقال روی هر پیام بزنید."
                            } else {
                                "Kept silently out of your main inbox. Tap any message to move it."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        if (spams.isEmpty()) {
            item(key = "empty_spam", contentType = "empty") {
                EmptyCategoryCard(
                    icon = Icons.Rounded.Report,
                    accent = SpamSlate,
                    title = if (isRtl) "هرزنامه‌ای وجود ندارد" else "No spam or promotional messages",
                    subtitle = if (isRtl) {
                        "پیامک‌های تبلیغاتی و انبوه به‌طور خودکار و بی‌صدا به اینجا منتقل می‌شوند."
                    } else {
                        "General ad blasts and promotional texts are filtered here automatically without notifications."
                    }
                )
            }
        } else {
            item(key = "spam_list_header", contentType = "section_header") {
                SectionLabelHeader(
                    title = if (isRtl) "فیلتر شده" else "FILTERED",
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            itemsIndexed(
                items = spams,
                key = { _, spam -> "spam_card_${spam.id}" },
                contentType = { _, _ -> "spam_row" }
            ) { idx, spam ->
                GroupedListRowContainer(
                    isFirst = idx == 0,
                    isLast = idx == spams.lastIndex,
                    dividerStartPadding = 14.dp,
                    dividerEndPadding = 14.dp
                ) {
                    StaggeredEntrance(index = idx) {
                        SpamMessageRow(
                            spam = spam,
                            onClick = { onOpenDetail(spam.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpamMessageRow(
    spam: ClassifiedSmsEntity,
    onClick: () -> Unit
) {
    val display = LocalDisplaySettings.current
    val interactionSource = remember { MutableInteractionSource() }
    val rawTitle = spam.brandName ?: spam.senderName.ifBlank { spam.senderAddress }
    val formattedTitle = remember(rawTitle, display.usePersianDigits) {
        if (SmsAddressUtils.isPhoneLike(rawTitle)) {
            PersianFormatters.isolateLtr(PersianFormatters.formatDigits(rawTitle, display.usePersianDigits))
        } else {
            rawTitle
        }
    }
    val rowTime = remember(spam.timestamp, display.isRtl, display.useJalaliCalendar, display.usePersianDigits) {
        PersianFormatters.formatRowTime(
            timestamp = spam.timestamp,
            isRtl = display.isRtl,
            useJalali = display.useJalaliCalendar,
            usePersianDigits = display.usePersianDigits
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.985f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(14.dp)
            .testTag("spam_card_${spam.id}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formattedTitle,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = rowTime,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        Text(
            text = spam.body,
            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
            color = TextMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
