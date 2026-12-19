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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClassifiedSmsEntity
import com.example.ui.components.EmptyCategoryCard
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "spam_summary") {
            HairlineCard {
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
                            contentDescription = "Spam filter",
                            tint = SpamSlate,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${PersianFormatters.formatIntFa(spams.size, display.usePersianDigits)} promotional messages filtered",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Kept silently out of your main inbox. Tap any message to move it.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        if (spams.isEmpty()) {
            item(key = "empty_spam") {
                EmptyCategoryCard(
                    icon = Icons.Rounded.Report,
                    accent = SpamSlate,
                    title = if (display.isRtl) "هرزنامه‌ای وجود ندارد" else "No spam or promotional messages",
                    subtitle = "General ad blasts and promotional texts are filtered here automatically without notifications."
                )
            }
        } else {
            item(key = "spam_list_card") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabelHeader(title = if (display.isRtl) "فیلتر شده" else "FILTERED")
                    HairlineCard {
                        spams.forEachIndexed { idx, spam ->
                            StaggeredEntrance(index = idx) {
                                val interactionSource = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pressScale(interactionSource, pressedScale = 0.985f)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null,
                                            onClick = { onOpenDetail(spam.id) }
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
                                            text = spam.brandName ?: spam.senderName.ifBlank { spam.senderAddress },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = PersianFormatters.formatRowTime(
                                                timestamp = spam.timestamp,
                                                isRtl = display.isRtl,
                                                useJalali = display.useJalaliCalendar,
                                                usePersianDigits = display.usePersianDigits
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    Text(
                                        text = spam.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (idx < spams.lastIndex) {
                                HorizontalDivider(
                                    color = PayamYarTokens.Colors.HairlineDivider,
                                    thickness = 0.7.dp,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
